program Prei_25;

uses
  Forms,
  Rei_25 in 'REI_25.PAS' {Rei40_25};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_25, Rei40_25);
  Application.Run;
end.
