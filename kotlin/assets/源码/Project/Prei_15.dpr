program Prei_15;

uses
  Forms,
  Rei_15 in 'REI_15.PAS' {Rei40_15};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_15, Rei40_15);
  Application.Run;
end.
