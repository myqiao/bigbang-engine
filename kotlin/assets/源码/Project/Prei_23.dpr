program Prei_23;

uses
  Forms,
  Rei_23 in 'REI_23.PAS' {Rei40_23};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_23, Rei40_23);
  Application.Run;
end.
